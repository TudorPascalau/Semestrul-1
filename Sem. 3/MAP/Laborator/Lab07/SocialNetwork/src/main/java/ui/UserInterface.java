package ui;

import domain.Community;
import domain.Friendship;
import domain.User;
import repository.RepositoryException;
import service.ServiceException;
import service.SocialNetworkService;
import service.UserCriteria;
import util.paging.Page;
import util.paging.Pageable;
import validation.ValidationException;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.List;
import java.util.Scanner;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static util.StreamHelper.stream;

/**
 * Console presentation using the supplied application service.
 */
public class UserInterface {
    private final SocialNetworkService service;
    private final Scanner scanner;
    private final int pageSize;

    /**
     * Creates a console interface using an already configured service.
     * @param service service that provides network operations
     * @param pageSize maximum number of entries per page when browsing paginated results
     * @throws IllegalArgumentException if the service is null
     */
    public UserInterface(SocialNetworkService service, int pageSize) {
        if (service == null) {
            throw new IllegalArgumentException("Service cannot be null");
        }

        if (pageSize <= 0) {
            throw new IllegalArgumentException("Page size must be positive");
        }

        this.service = service;
        this.scanner = new Scanner(System.in);
        this.pageSize = pageSize;
    }

    /**
     * Runs the menu; invalid operations are reported without stopping the menu.
     */
    public void run() {
        boolean running = true;
        while (running) {
            printMenu();

            if(!scanner.hasNextLine()) {
                break;
            }

            String option = scanner.nextLine().trim();

            try{
                switch (option) {
                    case "1":
                        addUser();
                        break;
                    case "2":
                        removeUser();
                        break;
                    case "3":
                        showUsers();
                        break;
                    case "4":
                        addFriendship();
                        break;
                    case "5":
                        removeFriendship();
                        break;
                    case "6":
                        showFriendships();
                        break;
                    case "7":
                        showCommunityCount();
                        break;
                    case "8":
                        showMostSociableCommunity();
                        break;
                    case "9":
                        showCommunities();
                        break;
                    case "10":
                        filterUsers();
                        break;
                    case "11":
                        sortUsers();
                        break;
                    case "12":
                        updateUser();
                        break;
                    case "13":
                        updateFriendship();
                        break;
                    case "14":
                        showFriends();
                        break;
                    case "0":
                        running = false;
                        break;
                    default:
                        System.out.println("Invalid option");
                }
            }
            catch (UIException e) {
                System.out.println(e.getMessage());

                if (e.getCause() instanceof java.util.NoSuchElementException) {
                    return;
                }
            }
            catch (IllegalArgumentException e) {
                System.out.println("Invalid argument: " + e.getMessage());
            }
            catch (ValidationException e) {
                System.out.println("Invalid data: " + e.getMessage());
            }
            catch (ServiceException e) {
                System.out.println("Operation could not be completed: " + e.getMessage());
            }
            catch (RepositoryException e) {
                System.out.println("Error storing data: " + e.getMessage());
            }
        }
    }

    private void printMenu() {
        System.out.println();
        System.out.println("1. Add user");
        System.out.println("2. Remove user");
        System.out.println("3. Show users");
        System.out.println("4. Add friendship");
        System.out.println("5. Remove friendship");
        System.out.println("6. Show friendships");
        System.out.println("7. Show community count");
        System.out.println("8. Show the most sociable community");
        System.out.println("9. Show all communities");
        System.out.println("10. Filter users");
        System.out.println("11. Sort users");
        System.out.println("12. Update user");
        System.out.println("13. Update friendship date");
        if (service.supportsPaging()) {
            System.out.println("14. Show friends of a user");
        }
        System.out.println("0. Exit");
        System.out.print("Option: ");
    }

    /**
     * Displays pages and handles next/previous navigation.
     * @param loadPage operation that retrieves the requested page
     * @param <T> type of the displayed elements
     */
    private <T> void browsePages(Function<Pageable, Page<T>> loadPage) {
        int pageNumber = 0;

        while (true) {
            Page<T> page = loadPage.apply(new Pageable(pageNumber, pageSize));
            int total = page.totalNumberOfElements();

            if (total == 0) {
                System.out.println("No result.");
                return;
            }

            int totalPages = 1 + (total - 1) / pageSize;
            if (pageNumber >= totalPages) {
                pageNumber = (totalPages - 1);
                continue;
            }

            page.elementsOnPage().forEach(System.out::println);
            System.out.printf("Page %d of %d%n", pageNumber + 1L, totalPages);

            switch (readLine("N = Next, P = Previous, 0 = Meniu: ")) {
                case "N", "n" -> {
                    if (pageNumber + 1 < totalPages) {
                        pageNumber++;
                    }
                }
                case "P", "p" -> {
                    if (pageNumber > 0) {
                        pageNumber--;
                    }
                }
                case "0" -> {
                    return;
                }
                default -> System.out.println("Invalid option.");
            }
        }
    }

    /**
     * Reads a search criterion and displays matching users.
     */
    private void filterUsers() {
        System.out.println("1. Last name equals");
        System.out.println("2. First name equals");
        System.out.println("3. Last name AND first name");
        System.out.println("4. Last name OR first name");
        System.out.println("5. Last name differs");
        System.out.println("6. First name differs");

        String option = readLine("Filter option: ");
        Predicate<User> criterion;

        switch (option) {
            case "1":
                criterion = UserCriteria.lastNameEquals(
                        readLine("Last name: "));
                break;

            case "2":
                criterion = UserCriteria.firstNameEquals(
                        readLine("First name: "));
                break;

            case "3":
                criterion = UserCriteria.lastNameEquals(
                                readLine("Last name: "))
                        .and(UserCriteria.firstNameEquals(
                                readLine("First name: ")));
                break;

            case "4":
                criterion = UserCriteria.lastNameEquals(
                                readLine("Last name: "))
                        .or(UserCriteria.firstNameEquals(
                                readLine("First name: ")));
                break;

            case "5":
                criterion = UserCriteria.lastNameEquals(
                        readLine("Last name: ")).negate();
                break;

            case "6":
                criterion = Predicate.not(
                        UserCriteria.firstNameEquals(
                                readLine("First name: ")));
                break;

            default:
                System.out.println("Invalid filter option.");
                return;
        }

        displayUsers(service.findUsers(criterion));
    }

    /**
     * Reads the sorting criterion and direction, then displays sorted users.
     */
    private void sortUsers() {
        System.out.println("1. Last name, then first name");
        System.out.println("2. First name, then last name");
        System.out.println("3. First name length, then first name");
        System.out.println("4. User ID");

        String option = readLine("Sort option: ");
        Comparator<User> comparator;

        switch (option) {
            case "1":
                comparator = Comparator
                        .comparing(User::getLastName, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(User::getFirstName, String.CASE_INSENSITIVE_ORDER)
                        .thenComparingLong(User::getId);
                break;

            case "2":
                comparator = Comparator
                        .comparing(User::getFirstName, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(User::getLastName, String.CASE_INSENSITIVE_ORDER)
                        .thenComparingLong(User::getId);
                break;

            case "3":
                comparator = Comparator
                        .comparingInt((User user) -> user.getFirstName().length())
                        .thenComparing(User::getFirstName, String.CASE_INSENSITIVE_ORDER)
                        .thenComparingLong(User::getId);
                break;

            case "4":
                comparator = Comparator.comparingLong(User::getId);
                break;

            default:
                System.out.println("Invalid sort option.");
                return;
        }

        System.out.println("1. Ascending");
        System.out.println("2. Descending");

        String direction = readLine("Direction: ");

        switch (direction) {
            case "1":
                break;

            case "2":
                comparator = comparator.reversed();
                break;

            default:
                System.out.println("Invalid direction.");
                return;
        }

        displayUsers(service.getSortedUsers(comparator));
    }

    private void displayUsers(List<User> users) {
        if (users.isEmpty()) {
            System.out.println("No users found.");
            return;
        }

        users.forEach(System.out::println);
    }

    private String readLine(String prompt) {
        System.out.print(prompt);

        try {
            return scanner.nextLine().trim();
        } catch (java.util.NoSuchElementException e) {
            throw new UIException("Input ended.", e);
        }
    }

    private Long readId(String prompt) {
        String input = readLine(prompt);

        try {
            return Long.parseLong(input);
        } catch (NumberFormatException e) {
            throw new UIException("ID must be a valid integer.", e);
        }
    }


    private void addUser() {
        String firstName = readLine("First name: ");
        String lastName = readLine("Last name: ");
        String username = readLine("Username: ");
        String password = readLine("Password: ");

        User addedUser = service.addUser(firstName, lastName, username, password);
        System.out.println("User added with ID " + addedUser.getId() + ".");
    }

    private void removeUser() {
        Long id = readId("User ID: ");

        service.removeUser(id);
        System.out.println("User removed.");
    }

    private void showUsers() {
        if (service.supportsPaging()) {
            browsePages(service::getUsersOnPage);
            return;
        }

        List<User> users = stream(service.getUsers()).collect(Collectors.toList());
        displayUsers(users);
    }

    /**
     * Reads a user ID and displays that user's friends page by page.
     */
    private void showFriends() {
        if (!service.supportsPaging()) {
            System.out.println("Friend pagination requires DATABASE.");
            return;
        }

        Long userId = readId("User ID: ");
        browsePages(pageable -> service.getFriendsOnPage(userId, pageable));
    }

    private void addFriendship() {
        Long first = readId("First user ID: ");
        Long second = readId("Second user ID: ");
        service.addFriendship(first, second);
        System.out.println("Friendship added.");
    }

    private void removeFriendship() {
        Long first = readId("First user ID: ");
        Long second = readId("Second user ID: ");
        service.removeFriendship(first, second);
        System.out.println("Friendship removed.");
    }

    private void showFriendships() {
        if (service.supportsPaging()) {
            browsePages(service::getFriendshipsOnPage);
            return;
        }

        List<Friendship> friendships = stream(service.getFriendships()).toList();

        if (friendships.isEmpty()) {
            System.out.println("No friendships found.");
            return;
        }

        friendships.forEach(System.out::println);
    }

    private void showCommunityCount() {
        System.out.println("Number of communities: " + service.getCommunityCount());
    }

    private void showMostSociableCommunity() {
        System.out.println("Most sociable community: "
                + service.getMostSociableCommunity());
    }

    private void showCommunities() {
        List<Community> communities = service.getCommunities();

        if (communities.isEmpty()) {
            System.out.println("No communities found in the network.");
            return;
        }

        communities.forEach(System.out::println);
    }

    private void updateUser() {
        Long id = readId("User ID: ");
        String firstName = readLine("New first name: ");
        String lastName = readLine("New last name: ");
        String username = readLine("New username: ");
        String password = readLine("New password (empty to keep current): ");

        service.updateUser(id, firstName, lastName, username, password);
        System.out.println("User updated.");
    }

    private void updateFriendship() {
        Long firstUserId = readId("First user ID: ");
        Long secondUserId = readId("Second user ID: ");
        String input = readLine("New start date and time (e.g. 2026-11-18T14:30): ");

        LocalDateTime friendsSince;
        try {
            friendsSince = LocalDateTime.parse(input);
        } catch (DateTimeParseException e) {
            throw new UIException("Enter a date and time like 2026-11-18T14:30.", e);
        }

        service.updateFriendship(firstUserId, secondUserId, friendsSince);
        System.out.println("Friendship updated.");
    }

}
